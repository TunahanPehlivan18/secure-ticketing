package com.ticketing.service;

import com.ticketing.dto.request.Requests.EventRequest;
import com.ticketing.dto.response.Responses.*;
import com.ticketing.entity.*;
import com.ticketing.exception.Exceptions.*;
import com.ticketing.repository.EventRepository;
import com.ticketing.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final UserRepository  userRepository;

    @Transactional
    public EventResponse createEvent(EventRequest.Create request, UUID ownerId) {
        Event event = eventRepository.save(Event.builder()
                .ownerId(ownerId)
                .title(request.title())
                .venue(request.venue())
                .startsAt(request.startsAt())
                .endsAt(request.endsAt())
                .capacity(request.capacity())
                .published(false)
                .build());

        log.info("Event created: id={} title='{}' capacity={} ownerId={}",
                event.getId(), event.getTitle(), event.getCapacity(), ownerId);
        return EventResponse.from(event);
    }

    @Transactional
    public EventResponse updateEvent(UUID eventId, EventRequest.Update request, UUID callerId) {
        Event event = findEventById(eventId);
        assertOwnerOrAdmin(event, callerId);

        if (request.title()    != null) event.setTitle(request.title());
        if (request.venue()    != null) event.setVenue(request.venue());
        if (request.startsAt() != null) event.setStartsAt(request.startsAt());
        if (request.endsAt()   != null) event.setEndsAt(request.endsAt());
        if (request.capacity() != null) event.setCapacity(request.capacity());

        event = eventRepository.save(event);
        log.info("Event updated: id={} title='{}' ownerId={} callerId={}",
                event.getId(), event.getTitle(), event.getOwnerId(), callerId);
        return EventResponse.from(event);
    }

    @Transactional
    public EventResponse publishEvent(UUID eventId, UUID callerId) {
        Event event = findEventById(eventId);
        assertOwnerOrAdmin(event, callerId);

        if (event.isPublished()) {
            throw new InvalidReservationStateException("Event is already published.");
        }

        event.setPublished(true);
        event = eventRepository.save(event);
        log.info("Event published: id={} title='{}' ownerId={} callerId={}",
                event.getId(), event.getTitle(), event.getOwnerId(), callerId);
        return EventResponse.from(event);
    }

    @Transactional(readOnly = true)
    public List<EventResponse> listEvents(UUID ownerId) {
        List<Event> events = ownerId != null
                ? eventRepository.findByOwnerId(ownerId)
                : eventRepository.findAll();
        return events.stream().map(EventResponse::from).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PageResponse<EventResponse> listPublicEvents(Instant from, Instant to, String q, int page, int size) {
        Page<Event> result = eventRepository.findPublicEvents(from, to, q, PageRequest.of(page, size));
        List<EventResponse> content = result.getContent().stream()
                .map(EventResponse::from).collect(Collectors.toList());
        return new PageResponse<>(content, page, size, result.getTotalElements(), result.getTotalPages());
    }

    public Event findEventById(UUID eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event", eventId));
    }

    private void assertOwnerOrAdmin(Event event, UUID callerId) {
        if (event.getOwnerId().equals(callerId)) return;

        User caller = userRepository.findById(callerId)
                .orElseThrow(() -> new ResourceNotFoundException("User", callerId));

        if (!caller.getRoleSet().contains(Role.ADMIN)) {
            throw new com.ticketing.exception.Exceptions.AccessDeniedException();
        }
    }
}
