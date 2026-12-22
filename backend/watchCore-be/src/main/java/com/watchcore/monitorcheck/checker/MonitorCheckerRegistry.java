package com.watchcore.monitorcheck.checker;

import com.watchcore.common.exception.BadRequestException;
import com.watchcore.monitor.enums.MonitorType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class MonitorCheckerRegistry {


    //Monitör tiplerini anahtar, bu tipleri denetleyen sınıfları ise value olarak tutacak olan değişitirlemez ana haritadır.
    private final Map<MonitorType, MonitorChecker> checkers;

    //constructor paramttresi olarak Lİst<monitorChecker>alır.
    //spirng burada proje içinde monitorchecker interfaceini implements eden
    // ve component olan tüm sınıfları bularak bir liste yapar ve bu constructora enjekte eder.
    public MonitorCheckerRegistry(List<MonitorChecker> monitorCheckers) {
        EnumMap<MonitorType, MonitorChecker> registeredCheckers =
                new EnumMap<>(MonitorType.class);

        for (MonitorChecker checker : monitorCheckers) {
            MonitorChecker existingChecker = registeredCheckers.put(
                    checker.supportedType(),
                    checker
            );

            if (existingChecker != null) {
                throw new IllegalStateException(
                        "Aynı monitor tipi için birden fazla checker tanımlandı: "
                                + checker.supportedType()
                );
            }
        }

        this.checkers = Map.copyOf(registeredCheckers);
    }

    public MonitorChecker getChecker(MonitorType monitorType) {
        MonitorChecker checker = checkers.get(monitorType);

        if (checker == null) {
            throw new BadRequestException(
                    monitorType + " monitor check henüz desteklenmiyor."
            );
        }

        return checker;
    }
}
