package br.com.onebyone.auto4doc.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController()
@RequestMapping("document")
public class DocumentController {

    @PostMapping()
    public ResponseEntity<Void> handleDocument(@RequestBody Object object) {
        log.info(object.toString());
        return ResponseEntity.noContent().build();
    }
}
