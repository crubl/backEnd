package app;

import org.springframework.stereotype.Component;

@Component
public class LockRegistry {
    public final Object domainLock = new Object();
}