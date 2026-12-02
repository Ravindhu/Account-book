package com.example.ledgerapp.data

enum class AccountType(val label: String) {
    CASH("Cash"),
    BANK_SAVINGS("Bank savings"),
    BANK_CURRENT("Bank current"),
    CREDIT_CARD("Credit card"),
    WALLET("Wallet"),
    PREPAID_CARD("Prepaid card"),
    DEMAT_CASH("Demat cash"),
    FOREIGN_CURRENCY("Foreign currency"),
    SECURITY_DEPOSIT("Security deposit"),
    OTHER("Other"),
}
