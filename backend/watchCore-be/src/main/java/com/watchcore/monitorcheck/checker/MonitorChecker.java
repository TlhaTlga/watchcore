package com.watchcore.monitorcheck.checker;

import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorType;
import com.watchcore.monitorcheck.model.MonitorCheckOutcome;

public interface MonitorChecker {

    MonitorType supportedType();

    MonitorCheckOutcome check(Monitor monitor);
}
