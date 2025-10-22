package com.github.klawru.controller.advice;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.zalando.problem.ProblemBuilder;
import org.zalando.problem.StatusType;
import org.zalando.problem.spring.web.advice.ProblemHandling;

import java.net.URI;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class WebControllerAdvice implements ProblemHandling {
    final MessageSource messageSource;

    @Override
    public ProblemBuilder prepare(Throwable throwable, StatusType status, URI type) {
        return ProblemHandling.super.prepare(throwable, status, type);
    }

}
