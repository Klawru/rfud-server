package com.github.klawru;

import org.springframework.boot.SpringApplication;

 class TestS3ProxyApplication {

    public static void main(String[] args) {
        SpringApplication.from(S3ProxyApplication::main).run(args);
    }

}
