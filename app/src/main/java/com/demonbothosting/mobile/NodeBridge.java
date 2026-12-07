package com.demonbothosting.mobile;
public final class NodeBridge {
 static { System.loadLibrary("node"); System.loadLibrary("demon_node_bridge"); }
 private NodeBridge() {}
 public static native int startNodeWithArguments(String[] arguments);
}