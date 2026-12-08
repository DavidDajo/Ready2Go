package com.example.ready2gobackend.payment;

import lombok.Builder;
import lombok.Value;

//What a payment provider tells us after a charge attempt
@Value
@Builder
public class ChargeResult {
    boolean success;
    String providerTxnId;
    String cardLast4;
    String failureReason;
}
