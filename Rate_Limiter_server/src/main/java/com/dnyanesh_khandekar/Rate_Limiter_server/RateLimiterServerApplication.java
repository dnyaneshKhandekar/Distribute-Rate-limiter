package com.dnyanesh_khandekar.Rate_Limiter_server;

import com.dnyanesh_khandekar.Rate_Limiter_server.Token_Bucket_algo.TokenBucket;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class RateLimiterServerApplication {

	public static void main(String[] args) {

		SpringApplication.run(RateLimiterServerApplication.class, args);
	}

}
