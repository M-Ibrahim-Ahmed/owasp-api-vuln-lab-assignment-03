package edu.nu.owaspapivulnlab.mapper;

import edu.nu.owaspapivulnlab.dto.AccountDTO;
import edu.nu.owaspapivulnlab.model.Account;
import java.math.BigDecimal;

public class AccountMapper {
    public static AccountDTO toDTO(Account account) {
        if (account == null) {
            return null;
        }

        AccountDTO dto = new AccountDTO();
        dto.setId(account.getId());
        dto.setBalance(BigDecimal.valueOf(account.getBalance()));
        dto.setAccountType("SAVINGS"); // Default type since it's not in the model
        return dto;
    }
}