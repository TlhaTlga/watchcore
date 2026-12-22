package com.watchcore.screenshot.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration//öncelik sahibi olduğunu belirtir
public class ScreenshotAsyncConfig {

    @Bean(name = "screenshotTaskExecutor")//metodun geri döneceği executor nesnesini conteynere kaydeder
    public Executor screenshotTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);//aynı anda alınabilecek ss sayısı
        executor.setMaxPoolSize(2); //donanımı yormamak için üst sınır
        executor.setQueueCapacity(40);// diğer ss isteklerini tutan kuyruk hacmi
        executor.setThreadNamePrefix("watchcore-screenshot-");//arkada çalışan isteklere isim verir
        executor.initialize();//parametreleri kullanarak iş havuzunu başlatır
        return executor;
    }
}
