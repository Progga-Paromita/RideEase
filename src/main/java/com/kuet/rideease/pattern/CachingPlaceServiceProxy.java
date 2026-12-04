package com.kuet.rideease.pattern;

import com.kuet.rideease.dto.PlaceDto;
import com.kuet.rideease.entity.Place;
import com.kuet.rideease.service.PlaceService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

// PATTERN: Proxy - Caches frequently read known places in memory and transparently invalidates the cache when an admin creates, edits, or deletes a place.
@Primary
@Service
public class CachingPlaceServiceProxy implements PlaceService {

    private final PlaceService delegate;
    private final AtomicReference<List<PlaceDto>> activePlacesCache = new AtomicReference<>();
    private final Map<Long, PlaceDto> placeByIdCache = new ConcurrentHashMap<>();

    public CachingPlaceServiceProxy(@Qualifier("realPlaceService") PlaceService delegate) {
        this.delegate = delegate;
    }

    @Override
    public List<PlaceDto> getActivePlaces() {
        List<PlaceDto> cached = activePlacesCache.get();
        if (cached != null) {
            return cached;
        }
        List<PlaceDto> loaded = List.copyOf(delegate.getActivePlaces());
        activePlacesCache.set(loaded);
        loaded.forEach(p -> placeByIdCache.put(p.getId(), p));
        return loaded;
    }

    @Override
    public List<PlaceDto> getAllPlaces() {
        return delegate.getAllPlaces();
    }

    @Override
    public PlaceDto getPlaceById(Long id) {
        return placeByIdCache.computeIfAbsent(id, delegate::getPlaceById);
    }

    @Override
    public Place getPlaceEntityById(Long id) {
        return delegate.getPlaceEntityById(id);
    }

    @Override
    public PlaceDto createPlace(PlaceDto.Request request) {
        PlaceDto created = delegate.createPlace(request);
        clearCache();
        return created;
    }

    @Override
    public PlaceDto updatePlace(Long id, PlaceDto.Request request) {
        PlaceDto updated = delegate.updatePlace(id, request);
        clearCache();
        return updated;
    }

    @Override
    public void deletePlace(Long id) {
        delegate.deletePlace(id);
        clearCache();
    }

    public void clearCache() {
        activePlacesCache.set(null);
        placeByIdCache.clear();
    }
}
