package com.dnyanesh_khandekar.Rate_Limiter_server.Controller;

import com.dnyanesh_khandekar.Rate_Limiter_server.DTO.RateLimitResult;
import com.dnyanesh_khandekar.Rate_Limiter_server.Service.RateLimiterService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

//import static com.sun.tools.javac.main.Option.X;

@RestController
@RequestMapping("/api")
public class TestController {

    @GetMapping("/orders")
    public ResponseEntity<?> getOrders() {
        System.out.println("order endpoint");
        return ResponseEntity.ok("request accepted in orders");
    }

    @GetMapping("/payments")
    public ResponseEntity<?> getPayments() {
        System.out.println("payment endpoint");
        return ResponseEntity.ok("request accepted in payments");
    }
}
