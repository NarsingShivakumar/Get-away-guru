package com.TravelWebsite.GetAwayGuru.service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.Instant;
/** Turns festive themes (Diwali, Christmas, Holi…) on and off when their campaign window opens/closes. */
@Component
@EnableScheduling
@ConditionalOnProperty(name="app.campaign.scheduler-enabled",havingValue="true",matchIfMissing=true)
public class CampaignScheduler {
    private static final Logger log=LoggerFactory.getLogger(CampaignScheduler.class);
    private final MobileConfigService config;
    public CampaignScheduler(MobileConfigService config){this.config=config;}
    @Scheduled(initialDelayString="${app.campaign.initial-delay-ms:15000}",fixedDelayString="${app.campaign.check-ms:60000}")
    public void tick(){
        try{config.applySchedule(Instant.now()).ifPresent(c->log.info("Campaign scheduler published v{} with theme {}",c.version(),c.activeThemeId()));}
        catch(RuntimeException e){log.warn("Campaign scheduler skipped: {}",e.getMessage());}
    }
}
