#!/usr/bin/env python3

import json
import os
import platform
import re
import shutil
import subprocess
import time
import urllib.error
import urllib.request


def read_linux_cpu_snapshot():
    with open("/proc/stat", "r", encoding="utf-8") as stat_file:
        values = [int(value) for value in stat_file.readline().split()[1:]]
    idle = values[3] + values[4]
    return sum(values), idle


def collect_linux_cpu_usage():
    first_total, first_idle = read_linux_cpu_snapshot()
    time.sleep(0.5)
    second_total, second_idle = read_linux_cpu_snapshot()
    total_delta = second_total - first_total
    idle_delta = second_idle - first_idle
    if total_delta <= 0:
        return 0.0
    return round((1 - idle_delta / total_delta) * 100, 2)


def collect_linux_memory_usage():
    values = {}
    with open("/proc/meminfo", "r", encoding="utf-8") as memory_file:
        for line in memory_file:
            key, raw_value = line.split(":", 1)
            values[key] = int(raw_value.strip().split()[0])
    total = values["MemTotal"]
    available = values.get("MemAvailable", values.get("MemFree", 0))
    return round((1 - available / total) * 100, 2)


def collect_linux_network_totals():
    network_in = 0
    network_out = 0
    with open("/proc/net/dev", "r", encoding="utf-8") as network_file:
        for line in network_file.readlines()[2:]:
            interface, values = line.split(":", 1)
            if interface.strip() == "lo":
                continue
            fields = values.split()
            network_in += int(fields[0])
            network_out += int(fields[8])
    return network_in, network_out


def collect_linux_metrics():
    disk_path = os.getenv("WATCHCORE_AGENT_DISK_PATH", "/")
    disk = shutil.disk_usage(disk_path)
    network_in, network_out = collect_linux_network_totals()
    with open("/proc/uptime", "r", encoding="utf-8") as uptime_file:
        uptime = int(float(uptime_file.read().split()[0]))
    process_count = sum(
        1
        for entry in os.listdir("/proc")
        if entry.isdigit()
    )
    return {
        "cpuUsage": collect_linux_cpu_usage(),
        "memoryUsage": collect_linux_memory_usage(),
        "diskUsage": round(disk.used / disk.total * 100, 2),
        "networkIn": network_in,
        "networkOut": network_out,
        "uptime": uptime,
        "loadAverage": round(os.getloadavg()[0], 2),
        "processCount": process_count,
    }


def run_command(*command):
    environment = os.environ.copy()
    environment["LC_ALL"] = "C"
    return subprocess.run(
        command,
        check=True,
        capture_output=True,
        text=True,
        env=environment,
    ).stdout


def collect_macos_cpu_usage():
    output = run_command("ps", "-A", "-o", "%cpu=")
    total_process_cpu = sum(
        float(value.strip())
        for value in output.splitlines()
        if value.strip()
    )
    logical_cpu_count = max(1, os.cpu_count() or 1)
    return round(min(100.0, total_process_cpu / logical_cpu_count), 2)


def collect_macos_memory_usage():
    total_memory = int(run_command("sysctl", "-n", "hw.memsize").strip())
    vm_stat = run_command("vm_stat")
    page_size_match = re.search(r"page size of (\d+) bytes", vm_stat)
    if not page_size_match:
        raise RuntimeError("macOS memory page size could not be read")

    page_size = int(page_size_match.group(1))
    page_values = {}
    for line in vm_stat.splitlines()[1:]:
        if ":" not in line:
            continue
        key, raw_value = line.split(":", 1)
        page_values[key] = int(raw_value.strip().rstrip("."))

    reclaimable_pages = sum(
        page_values.get(key, 0)
        for key in (
            "Pages free",
            "Pages inactive",
            "Pages speculative",
            "Pages purgeable",
        )
    )
    available_memory = reclaimable_pages * page_size
    used_memory = max(0, total_memory - available_memory)
    return round(used_memory / total_memory * 100, 2)


def collect_macos_network_totals():
    output = run_command("netstat", "-ibn")
    interface_totals = {}
    header = None

    for line in output.splitlines():
        fields = line.split()
        if "Name" in fields and "Ibytes" in fields and "Obytes" in fields:
            header = {
                "name": fields.index("Name"),
                "in": fields.index("Ibytes"),
                "out": fields.index("Obytes"),
            }
            continue

        if not header or len(fields) <= max(header.values()):
            continue

        interface = fields[header["name"]]
        if interface == "lo0":
            continue

        try:
            incoming = int(fields[header["in"]])
            outgoing = int(fields[header["out"]])
        except ValueError:
            continue

        previous = interface_totals.get(interface, (0, 0))
        interface_totals[interface] = (
            max(previous[0], incoming),
            max(previous[1], outgoing),
        )

    return (
        sum(values[0] for values in interface_totals.values()),
        sum(values[1] for values in interface_totals.values()),
    )


def collect_macos_uptime():
    boot_time = run_command("sysctl", "-n", "kern.boottime")
    seconds_match = re.search(r"sec\s*=\s*(\d+)", boot_time)
    if not seconds_match:
        raise RuntimeError("macOS boot time could not be read")
    return max(0, int(time.time()) - int(seconds_match.group(1)))


def collect_macos_metrics():
    disk_path = os.getenv("WATCHCORE_AGENT_DISK_PATH", "/")
    disk = shutil.disk_usage(disk_path)
    network_in, network_out = collect_macos_network_totals()
    process_output = run_command("ps", "-A", "-o", "pid=")
    process_count = sum(1 for line in process_output.splitlines() if line.strip())

    return {
        "cpuUsage": collect_macos_cpu_usage(),
        "memoryUsage": collect_macos_memory_usage(),
        "diskUsage": round(disk.used / disk.total * 100, 2),
        "networkIn": network_in,
        "networkOut": network_out,
        "uptime": collect_macos_uptime(),
        "loadAverage": round(os.getloadavg()[0], 2),
        "processCount": process_count,
    }


def collect_metrics():
    operating_system = platform.system()
    if operating_system == "Linux":
        return collect_linux_metrics()
    if operating_system == "Darwin":
        return collect_macos_metrics()
    raise RuntimeError(f"Unsupported operating system: {operating_system}")


def send_metrics(endpoint, token, metrics):
    request = urllib.request.Request(
        endpoint,
        data=json.dumps(metrics).encode("utf-8"),
        headers={
            "Content-Type": "application/json",
            "X-WatchCore-Agent-Token": token,
        },
        method="POST",
    )
    with urllib.request.urlopen(request, timeout=15) as response:
        return response.status


def main():
    endpoint = os.environ["WATCHCORE_AGENT_URL"].rstrip("/")
    token = os.environ["WATCHCORE_AGENT_TOKEN"]
    interval = max(
        30,
        int(os.getenv("WATCHCORE_AGENT_INTERVAL", "60")),
    )
    run_once = os.getenv("WATCHCORE_AGENT_ONCE", "false").lower() == "true"
    if not endpoint.endswith("/api/v1/agent/metrics"):
        endpoint += "/api/v1/agent/metrics"

    while True:
        try:
            status = send_metrics(endpoint, token, collect_metrics())
            print(f"WatchCore metrics delivered: HTTP {status}", flush=True)
        except (
            OSError,
            RuntimeError,
            subprocess.SubprocessError,
            ValueError,
            urllib.error.URLError,
            urllib.error.HTTPError,
        ) as exception:
            print(f"WatchCore delivery failed: {exception}", flush=True)
        if run_once:
            break
        time.sleep(interval)


if __name__ == "__main__":
    main()
