package de.sematrix.fadedrop.controller;

import de.sematrix.fadedrop.dto.Messages.*;
import de.sematrix.fadedrop.mapper.MessageMapper;
import de.sematrix.fadedrop.reader.MessageRequestReader;
import de.sematrix.fadedrop.service.MessageService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.InputStream;

@RestController
@RequestMapping(path = "/api/messages", consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE)
public class MessageController {
    private final MessageService messages;
    private final MessageRequestReader requests;

    public MessageController(MessageService messages, MessageRequestReader requests) {
        this.messages = messages;
        this.requests = requests;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Created create(InputStream body) throws IOException {
        Create input = requests.read(body, Create.class);
        var reference = messages.create(MessageMapper.decodeContent(input.content()), input.days(),
                MessageMapper.toProtection(input.protection()));
        return MessageMapper.toCreated(reference);
    }

    @PostMapping("/inspect")
    public Details inspect(InputStream body) throws IOException {
        Inspect input = requests.read(body, Inspect.class);
        return MessageMapper.toDetails(messages.inspect(input.token()));
    }

    @PostMapping("/open")
    public Opened open(InputStream body) throws IOException {
        Open input = requests.read(body, Open.class);
        return MessageMapper.toOpened(messages.open(input.token(), input.proof()));
    }
}
