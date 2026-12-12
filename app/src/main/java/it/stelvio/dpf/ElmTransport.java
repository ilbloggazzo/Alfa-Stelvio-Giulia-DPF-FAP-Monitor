package it.stelvio.dpf;
interface ElmTransport extends AutoCloseable {
    void connect() throws Exception;
    String command(String command) throws Exception;
    @Override void close();
}
