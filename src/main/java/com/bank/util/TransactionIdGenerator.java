package com.bank.util;

import java.util.UUID;

public final class TransactionIdGenerator {
    private TransactionIdGenerator() {}

    public static String next() {
        String randomId = UUID.randomUUID().toString().replace("-", "");
        return "TXN" + randomId.substring(0, 17);
    }
}
