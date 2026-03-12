package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.db.model.ExportJobState;
import br.com.onebyone.auto4doc.db.model.ExportJobStatus;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ExportProgressStore {

    private final Map<String, ExportJobState> jobs = new ConcurrentHashMap<>();

    public void put(String jobId, ExportJobState state) {
        jobs.put(jobId, state);
    }

    public Optional<ExportJobState> get(String jobId) {
        return Optional.ofNullable(jobs.get(jobId));
    }

    public void updateProgress(String jobId, int progress) {
        ExportJobState current = jobs.get(jobId);
        if (current != null && current.getStatus() == ExportJobStatus.RUNNING) {
            jobs.put(jobId, ExportJobState.running(progress));
        }
    }

    public void remove(String jobId) {
        jobs.remove(jobId);
    }

    public boolean exists(String jobId) {
        return jobs.containsKey(jobId);
    }
}
