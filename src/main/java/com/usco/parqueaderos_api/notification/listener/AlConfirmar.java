package com.usco.parqueaderos_api.notification.listener;

import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Escucha un evento en segundo plano cuando la transacción que lo publicó ya está guardada. Antes de eso, otro hilo
 * todavía lee la base como estaba.
 */
@Async
@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@interface AlConfirmar {}
