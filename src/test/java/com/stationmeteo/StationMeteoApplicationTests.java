package com.stationmeteo;

import com.stationmeteo.config.AppConfig.StationProperties;
import com.stationmeteo.config.AppConfig.SystemClockBean;
import com.stationmeteo.service.StationOverviewService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class StationMeteoApplicationTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private StationOverviewService stationOverviewService;

    @Test
    void contextLoadsAndExplicitBeansExist() {
        assertThat(applicationContext.containsBean("stationProperties")).isTrue();
        assertThat(applicationContext.containsBean("systemClockBean")).isTrue();

        StationProperties props = applicationContext.getBean(StationProperties.class);
        SystemClockBean clock = applicationContext.getBean(SystemClockBean.class);

        assertThat(props.getNom()).isEqualTo("StationMeteo-Backend");
        assertThat(clock.getFormattedNow()).isNotBlank();
        assertThat(stationOverviewService.getStationProperties()).isSameAs(props);
    }
}
