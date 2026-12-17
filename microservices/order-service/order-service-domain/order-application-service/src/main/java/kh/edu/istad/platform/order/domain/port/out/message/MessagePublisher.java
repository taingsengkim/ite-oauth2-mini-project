package kh.edu.istad.platform.order.domain.port.out.message;

public interface MessagePublisher
{
    void publish(String message);
}
