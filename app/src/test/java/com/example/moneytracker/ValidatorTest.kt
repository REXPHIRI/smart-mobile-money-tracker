package com.example.moneytracker

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorTest {

    @Test fun zeroAmount_isRejected() = assertFalse(Validator.isValidAmount(0.0))

    @Test fun negativeAmount_isRejected() = assertFalse(Validator.isValidAmount(-100.0))

    @Test fun emptyAmount_isRejected() = assertFalse(Validator.isValidAmount(null))

    @Test fun positiveAmount_isAccepted() = assertTrue(Validator.isValidAmount(500.0))

    @Test fun emptyCategory_isRejected() = assertFalse(Validator.isValidCategory(""))

    @Test fun validCategory_isAccepted() = assertTrue(Validator.isValidCategory("Food"))
}