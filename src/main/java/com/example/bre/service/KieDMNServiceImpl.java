package com.example.bre.service;

import eu.glsitservices.ecs.bre.component.KieComponent;
import eu.glsitservices.ecs.bre.exception.MissingDmnException;
import eu.glsitservices.ecs.bre.model.MessagingRequestDTO;
import eu.glsitservices.ecs.bre.model.ParcelLaneSpeedDTO;
import eu.glsitservices.ecs.bre.model.RDORequestDTO;
import eu.glsitservices.ecs.bre.model.ShipmentDTO;
import eu.glsitservices.ecs.bre.utils.DMNThreadContext;
import eu.glsitservices.ecs.bre.utils.TimeFormatterUtil;
import lombok.RequiredArgsConstructor;
import org.kie.dmn.api.core.DMNContext;
import org.kie.dmn.api.core.DMNModel;
import org.kie.dmn.api.core.DMNResult;
import org.kie.dmn.api.core.DMNRuntime;
import org.kie.dmn.api.core.event.AfterEvaluateDecisionTableEvent;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import static eu.glsitservices.ecs.bre.utils.Constants.*;

@RequiredArgsConstructor
@Service
public class KieDMNServiceImpl implements KieDMNService {

    private final KieComponent kieComponent;
    private final Logger logger = Logger.getLogger(getClass().getName());
    private final TimeFormatterUtil tfu;
    private final ResourceLoader resourceLoader;

    @Override
    public Object getProducts(RDORequestDTO rdoRequestDTO, boolean fullResult) {
        Object result;
        DMNThreadContext.clean();
        String logMsg;
        long start = System.currentTimeMillis();
        DMNResult dmnResult;
        try {
            DMNModel dmnModel = null;
            DMNRuntime dmnRuntime = kieComponent.getDmnRuntime();

            if (rdoRequestDTO.getDestinationCountry().equalsIgnoreCase("DE"))
                dmnModel = kieComponent.getRdoDmnModelDE();
            else if (rdoRequestDTO.getDestinationCountry().equalsIgnoreCase("AT"))
                dmnModel = kieComponent.getRdoDmnModelAT();
            else
                logger.info("No valid RDO Options found for Destination Country: " + rdoRequestDTO.getDestinationCountry());

            if (dmnModel == null)
                throw new MissingDmnException("No valid RDO Options found for Destination Country: " + rdoRequestDTO.getDestinationCountry());

            DMNContext dmnContext = kieComponent.getNewDmnContext();
            dmnContext.set(DMN_FIELD_PRODUCT,                   rdoRequestDTO.getProduct());
            dmnContext.set(DMN_FIELD_SERVICES,                  rdoRequestDTO.getServices());
            dmnContext.set(DMN_FIELD_STATUS,                    rdoRequestDTO.getStatus());
            dmnContext.set(DMN_FIELD_CUSTOMER_ID,               rdoRequestDTO.getCustomerId());
            dmnContext.set(DMN_FIELD_CONTACT_ID,                rdoRequestDTO.getContactId());
            dmnContext.set(DMN_FIELD_DESTINATION_POSTAL_CODE,   rdoRequestDTO.getDestinationPostalCode());
            dmnContext.set(DMN_FIELD_ATTRIBUTES,                rdoRequestDTO.getAttributes());
            dmnResult = dmnRuntime.evaluateAll(dmnModel, dmnContext);
            result = dmnResult.getDecisionResultByName("FinalRDOResult").getResult();
            long duration = System.currentTimeMillis() - start;

            // Retrieve ONLY the rules triggered by this specific request
            List<AfterEvaluateDecisionTableEvent> selectedRules = DMNThreadContext.getEvents();
            String resultRules = extractRulesAsText(selectedRules);

            logMsg = tfu.getCurrentBerlinDateTime() + " [" + rdoRequestDTO.getParcelId() + "] INFO_201_01 getRdoOptions took: " + duration + LOG_SPEED_RESULT + result.toString() + LOG_FOR + rdoRequestDTO + LOG_DMN_RULES + resultRules;
            logger.info(logMsg);
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - start;
            logMsg = tfu.getCurrentBerlinDateTime() + " [" + rdoRequestDTO.getParcelId() + "] ERROR_201_03 getRdoOptions took: " + duration + LOG_SPEED_EXCEPTION + e.getMessage();
            logger.info(logMsg);
            throw e;
        } finally {
            DMNThreadContext.clean();
        }

        if (fullResult) {
            Map<String, Object> mapResult = new HashMap<>();
            mapResult.put("decisionResults", dmnResult.getDecisionResults());
            mapResult.put("parcelData", rdoRequestDTO);
            return mapResult;
        } else {
            return result;
        }
    }
}