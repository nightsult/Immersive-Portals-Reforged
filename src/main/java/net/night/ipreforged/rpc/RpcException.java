package net.night.ipreforged.rpc;

final class RpcException extends RuntimeException {

    RpcException(String reason) {
        super(reason, null, false, false);
    }
}
