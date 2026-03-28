package net.tae0y.hellospringaimcp.app;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import net.tae0y.hellospringaimcp.tool.DateTimeTools;

@SpringBootApplication(scanBasePackages = "net.tae0y.hellospringaimcp")
public class HellospringaimcpApplication {
  public static void main(String[] args) {
    SpringApplication.run(HellospringaimcpApplication.class, args);
  }

  @Bean
  public ToolCallbackProvider dateTimeToolsProvider(DateTimeTools dateTimeTools) {
    return MethodToolCallbackProvider.builder().toolObjects(dateTimeTools).build();
  }
}
