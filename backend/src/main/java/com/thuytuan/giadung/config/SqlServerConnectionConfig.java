package com.thuytuan.giadung.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.util.StringUtils;

public class SqlServerConnectionConfig implements EnvironmentPostProcessor, Ordered {
    @Override
    public int getOrder() {
        return ConfigDataEnvironmentPostProcessor.ORDER + 1;
    }

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        String url = environment.getProperty("spring.datasource.url", "");
        if (!url.startsWith("jdbc:sqlserver:")) {
            return;
        }

        if (!StringUtils.hasText(environment.getProperty("spring.datasource.username"))) {
            throw new IllegalStateException("Thiếu tài khoản SQL Server. Hãy cấu hình DATABASE_USERNAME.");
        }
        if (!StringUtils.hasText(environment.getProperty("spring.datasource.password"))) {
            throw new IllegalStateException(
                "Thiếu mật khẩu SQL Server. Hãy đặt DATABASE_PASSWORD trong cấu hình chạy IntelliJ.");
        }
    }
}
