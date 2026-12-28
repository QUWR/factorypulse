package com.factorypulse.ingest;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DltReplayController {

    private final DltReplayService dltReplayService;

    public DltReplayController(DltReplayService dltReplayService) {
        this.dltReplayService = dltReplayService;
    }

    @PostMapping("/admin/dlt/replay")
    public ReplayResult replay() {
        return new ReplayResult(dltReplayService.replay());
    }

    public record ReplayResult(int replayed) {   // { "replayed": 1 } 모양으로 나감
    }
}
