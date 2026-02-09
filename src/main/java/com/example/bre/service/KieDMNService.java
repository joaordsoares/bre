package com.example.bre.service;

import eu.glsitservices.ecs.bre.model.MessagingRequestDTO;
import eu.glsitservices.ecs.bre.model.ParcelLaneSpeedDTO;
import eu.glsitservices.ecs.bre.model.RDORequestDTO;
import eu.glsitservices.ecs.bre.model.ShipmentDTO;

public interface KieDMNService {
    // Products
    Object getProducts(RDORequestDTO rdoRequestDTO, boolean fullResult);
}
