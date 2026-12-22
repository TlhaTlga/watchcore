

//ai analizlerini arka planda çalıştırmak için özel bir iş parçacığı havuzu yapılandırır


package com.watchcore.aianalysis.config;



import org.springframework.context.annotation.Bean; // bu sınıf yönetilen bir nesnedir
import org.springframework.context.annotation.Configuration; // yapılandırılmıştır
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
public class AiAnalysisAsyncConfig {

    @Bean(name = "aiAnalysisTaskExecutor")
    public Executor aiAnalysisTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);//aynı anda iki tane iş çalıştırılabilir.
        executor.setMaxPoolSize(2);//en fazla iki tane iş çalıştırılır
        executor.setQueueCapacity(100);//aynı anda iki iş çalışıyorsa 100 iş kuyrukta bekler
        executor.setThreadNamePrefix("watchcore-ai-");
        executor.initialize();
        return executor;
    }
}
