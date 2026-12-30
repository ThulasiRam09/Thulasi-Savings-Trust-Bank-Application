package com.bank.service;

import com.bank.dto.PagedTransactionsDTO;
import com.bank.dto.RecipientLookupDTO;
import com.bank.dto.TransactionDTO;
import com.bank.dto.TransactionReceiptDTO;
import com.bank.dto.TransferRequestDTO;
import com.bank.security.CustomerPrincipal;

import java.time.LocalDate;
import java.util.List;

public interface TransactionService {

    List<TransactionDTO> getTransactionsByAccountNumber(Long customerId, String accountNumber);

    List<TransactionDTO> getTransactionsForCustomer(Long customerId);

    List<TransactionDTO> getAllTransactions();

    RecipientLookupDTO lookupRecipient(Long customerId, String accountNumber);

    List<TransactionDTO> transferFunds(Long customerId, String idempotencyKey,
                                       TransferRequestDTO transferRequest);

    PagedTransactionsDTO searchTransactions(CustomerPrincipal principal,
                                            String query,
                                            String type,
                                            String accountNumber,
                                            LocalDate fromDate,
                                            LocalDate toDate,
                                            int page,
                                            int size);

    String exportCsv(CustomerPrincipal principal,
                     String query,
                     String type,
                     String accountNumber,
                     LocalDate fromDate,
                     LocalDate toDate);

    TransactionReceiptDTO getReceipt(CustomerPrincipal principal, String transactionId);
}
