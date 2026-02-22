package com.example.demo.common

import org.slf4j.Logger
import org.slf4j.LoggerFactory
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty

fun <T : Any> T.logger(): ReadOnlyProperty<T, Logger> =
    object : ReadOnlyProperty<T, Logger> {
        @Volatile
        private var logger: Logger? = null

        override fun getValue(thisRef: T, property: KProperty<*>): Logger =
            logger ?: LoggerFactory.getLogger(thisRef::class.java.enclosingClass ?: thisRef::class.java).also { logger = it }
    }

fun logger(): ReadOnlyProperty<Any, Logger> =
    object : ReadOnlyProperty<Any, Logger> {
        @Volatile
        private var logger: Logger? = null

        override fun getValue(thisRef: Any, property: KProperty<*>): Logger =
            logger ?: LoggerFactory.getLogger(thisRef::class.java.enclosingClass ?: thisRef::class.java).also { logger = it }
    }
