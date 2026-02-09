package com.example.bre.component;

import eu.glsitservices.ecs.bre.utils.DMNThreadContext;
import eu.glsitservices.ecs.bre.utils.TimeFormatterUtil;
import lombok.Getter;
import lombok.Setter;
import org.kie.api.KieServices;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.KieRuntimeFactory;
import org.kie.dmn.api.core.DMNContext;
import org.kie.dmn.api.core.DMNModel;
import org.kie.dmn.api.core.DMNRuntime;
import org.kie.dmn.api.core.event.AfterEvaluateDecisionTableEvent;
import org.kie.dmn.core.api.event.DefaultDMNRuntimeEventListener;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.logging.Logger;

@Setter
@Getter
@Component
public class KieComponent {

    // RDO Options
    private DMNModel rdoDmnModelDE = null;
    private DMNModel rdoDmnModelAT = null;

    // Signature Service
    private DMNModel signatureDmnModelDE = null;

    // Messaging Trigger
    private DMNModel messagingTriggerDmnModelDE = null;

    // Parcel Lane Speed - DE
    private DMNModel parcelLaneSpeedDE = null;

    private DMNRuntime dmnRuntime = null;
    private final TimeFormatterUtil tfu = new TimeFormatterUtil();
    private final Logger logger = Logger.getLogger(getClass().getName());

    @PostConstruct
    void createKieContainer() {
        logger.info("---- KieComponent createModels Started ----");

        KieServices kieServices = KieServices.Factory.get();
        KieContainer kieContainer = kieServices.getKieClasspathContainer("eci-dmn");
        dmnRuntime = KieRuntimeFactory.of(kieContainer.getKieBase()).get(DMNRuntime.class);
        // Joao Added DefaultDMNRuntimeEventListener()
        dmnRuntime.addListener(new DefaultDMNRuntimeEventListener() {
            @Override
            public void afterEvaluateDecisionTable(AfterEvaluateDecisionTableEvent event) {
                // This automatically saves to the storage for the CURRENT thread only
                DMNThreadContext.addEvent(event);
            }
        });
        // Load Signature Service DMN model DE
        signatureDmnModelDE = getNewModel("https://gls-group.eu/dmn/SignatureServiceDMN-example", "SignatureServiceDMN_DE");

        logger.info(tfu.getCurrentBerlinDateTime() + " -- KieComponent createModels Finished  ----");
    }

    public DMNContext getNewDmnContext() {
        return dmnRuntime.newContext();
    }

    public DMNModel getNewModel(String namespace, String modelName) {
        DMNModel dmnModel = dmnRuntime.getModel(namespace, modelName);
        String logMsg = "";
        if (dmnModel != null) {
            logMsg = tfu.getCurrentBerlinDateTime() + " -- KieComponent : Loaded DMN model with namespace '" + namespace + "' and name '" + modelName + "'";
            logger.info(logMsg);
        } else {
            logMsg = tfu.getCurrentBerlinDateTime() + " -- KieComponent : Cannot load DMN model with namespace '" + namespace + "' and name '" + modelName + "'";
            logger.info(logMsg);
        }
        return dmnModel;
    }


}
