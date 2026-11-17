package br.com.novexa.erp.service;

import br.com.novexa.erp.repository.RecebivelRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class LiquidacaoAutomaticaCartaoSchedulerConditionTest {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(SchedulerTestConfiguration.class)
            .withBean(RecebivelRepository.class, () -> mock(RecebivelRepository.class))
            .withBean(LiquidacaoRecebivelService.class, () -> mock(LiquidacaoRecebivelService.class));

    @Test
    void schedulerPermaneceHabilitadoPorPadrao() {
        contextRunner.run(context -> assertThat(context)
                .hasSingleBean(LiquidacaoAutomaticaCartaoScheduler.class));
    }

    @Test
    void propriedadeDesativaSchedulerQuandoSolicitado() {
        contextRunner.withPropertyValues("novexa.scheduler.liquidacao-automatica.enabled=false")
                .run(context -> assertThat(context)
                        .doesNotHaveBean(LiquidacaoAutomaticaCartaoScheduler.class));
    }

    @Configuration(proxyBeanMethods = false)
    @Import(LiquidacaoAutomaticaCartaoScheduler.class)
    static class SchedulerTestConfiguration {}
}
