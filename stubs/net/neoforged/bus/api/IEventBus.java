package net.neoforged.bus.api;
public interface IEventBus { <T> void addListener(java.util.function.Consumer<T> consumer); <T extends Event> void addListener(Class<T> type, java.util.function.Consumer<T> consumer); <T extends Event> void addListener(EventPriority priority, Class<T> type, java.util.function.Consumer<T> consumer); }
