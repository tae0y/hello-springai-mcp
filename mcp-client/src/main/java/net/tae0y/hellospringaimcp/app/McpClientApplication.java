package net.tae0y.hellospringaimcp.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "net.tae0y.hellospringaimcp")
public class McpClientApplication {
  public static void main(String[] args) {
    SpringApplication.run(McpClientApplication.class, args);
  }
}
