package it.stelvio.dpf;
interface ElmTransport extends AutoCloseable {
    void connect() throws Exception;
    String command(String command) throws Exception;
    String listenOilCan() throws Exception;
    @Override void close();
}
