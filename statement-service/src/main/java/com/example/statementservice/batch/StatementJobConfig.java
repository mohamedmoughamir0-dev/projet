package com.example.statementservice.batch;

import com.example.statementservice.entities.Statement;
import com.example.statementservice.feign.EbankRestClient;
import com.example.statementservice.model.AccountMonthOperations;
import com.example.statementservice.repository.StatementRepository;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.YearMonth;

/** Job Spring Batch : lecture (comptes + opérations du mois) -> traitement (totaux) -> écriture (relevés uniques). */
@Configuration
public class StatementJobConfig {
    public static final String JOB_NAME = "monthlyStatementJob";

    @Bean
    @StepScope
    public StatementItemReader statementItemReader(EbankRestClient ebankRestClient,
                                                   @Value("#{jobParameters['month']}") String month) {
        return new StatementItemReader(ebankRestClient, YearMonth.parse(month));
    }

    @Bean
    public StatementItemProcessor statementItemProcessor() {
        return new StatementItemProcessor();
    }

    @Bean
    public StatementItemWriter statementItemWriter(StatementRepository repository) {
        return new StatementItemWriter(repository);
    }

    @Bean
    public Step statementStep(JobRepository jobRepository, PlatformTransactionManager transactionManager,
                              StatementItemReader reader, StatementItemProcessor processor, StatementItemWriter writer) {
        return new StepBuilder("statementStep", jobRepository)
                .<AccountMonthOperations, Statement>chunk(10)
                .reader(reader)
                .processor(processor)
                .writer(writer)
                .transactionManager(transactionManager)
                .build();
    }

    @Bean
    public Job monthlyStatementJob(JobRepository jobRepository, Step statementStep) {
        return new JobBuilder(JOB_NAME, jobRepository)
                .start(statementStep)
                .build();
    }
}
