package dev.engine_room.flywheel.backend.util;
public abstract class ReferenceCounted { public int referenceCount() { return 0; } public boolean isDeleted() { return false; } public void acquire() {} public void release() {} }
