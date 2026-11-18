package com.coxitas.projetoapijava.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/** Pool de threads dedicado à geração de relatórios (não bloqueia as threads HTTP). */
@Configuration
public class AsyncConfig {

    public static final String EXECUTOR_RELATORIOS = "relatorioExecutor";

    @Bean(name = EXECUTOR_RELATORIOS)
    public ThreadPoolTaskExecutor relatorioExecutor(@Value("${app.relatorios.threads:4}") int threads) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setThreadNamePrefix("relatorio-");
        executor.setCorePoolSize(threads);
        executor.setMaxPoolSize(threads);
        executor.setQueueCapacity(200);
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }
}
