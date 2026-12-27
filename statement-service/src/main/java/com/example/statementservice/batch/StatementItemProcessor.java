package com.example.statementservice.batch;

import com.example.statementservice.entities.Statement;
import com.example.statementservice.entities.StatementLine;
import com.example.statementservice.model.AccountMonthOperations;
import com.example.statementservice.model.OperationDto;
import org.springframework.batch.infrastructure.item.ItemProcessor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Traitement : calcule les soldes d'ouverture et de clôture et les totaux, et prépare le relevé du compte. */
public class StatementItemProcessor implements ItemProcessor<AccountMonthOperations, Statement> {

    @Override
    public Statement process(AccountMonthOperations item) {
        List<OperationDto> ops = item.operations();
        if (ops.isEmpty()) return null; // aucun relevé sans opération
        OperationDto first = ops.get(0);
        OperationDto last = ops.get(ops.size() - 1);
        // solde avant la première opération du mois
        double opening = "DEBIT".equals(first.type())
                ? first.balanceAfter() + first.amount()
                : first.balanceAfter() - first.amount();
        double totalDebit = ops.stream().filter(o -> "DEBIT".equals(o.type())).mapToDouble(OperationDto::amount).sum();
        double totalCredit = ops.stream().filter(o -> "CREDIT".equals(o.type())).mapToDouble(OperationDto::amount).sum();

        Statement statement = new Statement();
        statement.setAccountId(item.accountId());
        statement.setCustomerId(item.customerId());
        statement.setMonth(item.month());
        statement.setOpeningBalance(round(opening));
        statement.setClosingBalance(round(last.balanceAfter()));
        statement.setTotalDebit(round(totalDebit));
        statement.setTotalCredit(round(totalCredit));
        statement.setOperationsCount(ops.size());
        statement.setGeneratedAt(Instant.now());

        List<StatementLine> lines = new ArrayList<>();
        for (OperationDto op : ops) {
            StatementLine line = new StatementLine();
            line.setOperationId(op.id());
            line.setOperationDate(op.operationDate());
            line.setDescription(op.description());
            line.setType(op.type());
            line.setAmount(op.amount());
            line.setBalanceAfter(op.balanceAfter());
            lines.add(line);
        }
        statement.replaceLines(lines);
        return statement;
    }

    private static double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
