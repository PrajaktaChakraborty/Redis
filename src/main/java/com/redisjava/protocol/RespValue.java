package com.redisjava.protocol;

public sealed interface RespValue
        permits RespSimpleString, RespError, RespInteger, RespBulkString, RespArray {
}
