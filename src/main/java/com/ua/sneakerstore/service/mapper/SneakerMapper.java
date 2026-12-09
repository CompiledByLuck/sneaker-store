package com.ua.sneakerstore.service.mapper;

import com.ua.sneakerstore.domain.Sneaker;
import com.ua.sneakerstore.web.dto.SneakerCardDto;
import com.ua.sneakerstore.web.dto.SneakerDetailDto;
import com.ua.sneakerstore.web.dto.SneakerRequest;

public interface SneakerMapper {

    SneakerCardDto toCard(Sneaker sneaker);

    SneakerDetailDto toDetail(Sneaker sneaker);

    Sneaker toDomain(SneakerRequest request);
}