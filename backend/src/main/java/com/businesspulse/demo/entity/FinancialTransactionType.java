package com.businesspulse.demo.entity;

// Money that does not come from sales, purchases, expenses or payroll.
public enum FinancialTransactionType {

    OPENING_BALANCE(true),
    OWNER_INVESTMENT(true),
    LOAN_RECEIVED(true),
    OTHER_INCOME(true),
    OWNER_WITHDRAWAL(false),
    LOAN_REPAYMENT(false),
    TAX_PAYMENT(false);

    private final boolean moneyIn;

    FinancialTransactionType(boolean moneyIn) {
        this.moneyIn = moneyIn;
    }

    public boolean isMoneyIn() {
        return moneyIn;
    }
}
