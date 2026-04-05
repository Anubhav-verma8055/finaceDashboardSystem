package com.example.financedashboard.event;

import java.util.Set;

public record CacheInvalidationEvent(Set<String> cacheNames, boolean warmDashboardSummary) { }
