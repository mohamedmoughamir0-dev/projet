package com.example.statementservice.service;

import com.example.statementservice.repository.StatementRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.YearMonth;

/** Lancement du job : à la demande (conseiller) ou automatiquement chaque mois pour le mois écoulé. */
@Service
public class StatementJobService {
    private static final Logger log = LoggerFactory.getLogger(StatementJobService.class);

    public record JobResult(Long executionId, String month, String status, long statementsForMonth) {
    }

    private final JobOperator jobOperator;
    private final Job monthlyStatementJob;
    private final StatementRepository statementRepository;

    public StatementJobService(JobOperator jobOperator, Job monthlyStatementJob, StatementRepository statementRepository) {
        this.jobOperator = jobOperator;
        this.monthlyStatementJob = monthlyStatementJob;
        this.statementRepository = statementRepository;
    }

    public JobResult run(YearMonth month) throws Exception {
        JobParameters parameters = new JobParametersBuilder()
                .addString("month", month.toString())
                // chaque lancement est une nouvelle exécution : on peut relancer le même mois sans créer de doublon
                .addLong("launchedAt", System.currentTimeMillis())
                .toJobParameters();
        JobExecution execution = jobOperator.start(monthlyStatementJob, parameters);
        return new JobResult(execution.getId(), month.toString(), execution.getStatus().name(),
                statementRepository.countByMonth(month.toString()));
    }

    /** Planification mensuelle : le 1er de chaque mois à 02:00, relevés du mois précédent. */
    @Scheduled(cron = "${statements.schedule.cron:0 0 2 1 * *}")
    public void monthlyRun() {
        YearMonth previous = YearMonth.now().minusMonths(1);
        try {
            JobResult result = run(previous);
            log.info("Relevés {} générés : {}", previous, result);
        } catch (Exception e) {
            log.error("Échec de la génération des relevés de {}", previous, e);
        }
    }
}
