package Future.Jarvis.embodied.adapters;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class HardwareAdapterRegistry {

    private final List<HardwareAdapter> adapters;
    private final Map<String, HardwareAdapter> byProtocol = new ConcurrentHashMap<>();

    public HardwareAdapterRegistry(List<HardwareAdapter> adapters) {
        this.adapters = adapters == null ? List.of() : adapters;
    }

    @PostConstruct
    void initialize() {
        for (HardwareAdapter adapter : adapters) {
            byProtocol.put(adapter.protocol(), adapter);
        }
    }

    public Optional<HardwareAdapter> findByProtocol(String protocol) {
        if (protocol == null || protocol.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(byProtocol.get(protocol));
    }

    public Optional<HardwareAdapter> findForDeviceType(String deviceType) {
        return adapters.stream().filter(adapter -> adapter.supportsDeviceType(deviceType)).findFirst();
    }

    public List<String> supportedProtocols() {
        return byProtocol.keySet().stream().sorted().toList();
    }

    public int adapterCount() {
        return byProtocol.size();
    }
}
