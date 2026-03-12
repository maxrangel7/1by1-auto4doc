package br.com.onebyone.auto4doc.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/actuator")
public class HeapInfoController {

    @GetMapping("/heap")
    public ResponseEntity<Map<String, Object>> heap() {
        Runtime rt = Runtime.getRuntime();
        long max = rt.maxMemory() / 1048576;
        long used = (rt.totalMemory() - rt.freeMemory()) / 1048576;
        long realFree = max - used;

        return ResponseEntity.ok(Map.of(
                "maxMB", max,
                "usedMB", used,
                "freeMB", realFree,
                "message", max >= 8192 ? "Heap configurado com limite >= 8GB (OK)" : "Heap max atual: " + max + "MB (verifique -Xmx)"
        ));
    }
}
