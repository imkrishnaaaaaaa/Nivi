package com.nivi.app.domain.model

// Stored as their names in Room (see Converters). Renaming a value breaks rows already saved.
enum class AccountType { CASH, BANK, UPI, CREDIT_CARD, WALLET, OTHER }
enum class TransactionType { EXPENSE, INCOME, TRANSFER }
enum class SyncStatus { LOCAL, PENDING, SYNCED, CONFLICT, FAILED }
