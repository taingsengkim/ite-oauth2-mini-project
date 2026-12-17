package kh.edu.istad.platform.customer.grpc;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import kh.edu.istad.platform.customer.domain.usecase.QueryCustomerUseCase;
import org.springframework.grpc.server.service.GrpcService;

@GrpcService
public class CustomerGrpcService extends CustomerLookupGrpc.CustomerLookupImplBase {

    private final QueryCustomerUseCase queryCustomerUseCase;

    public CustomerGrpcService(QueryCustomerUseCase queryCustomerUseCase) {
        this.queryCustomerUseCase = queryCustomerUseCase;
    }

    @Override
    public void listCustomers(
            ListCustomersRequest request,
            StreamObserver<ListCustomersReply> observer) {
        queryCustomerUseCase.findAll()
                .map(customer -> CustomerSummary.newBuilder()
                        .setUsername(customer.getUsername())
                        .build())
                .collectList()
                .map(customers -> ListCustomersReply.newBuilder()
                        .addAllCustomers(customers)
                        .build())
                .subscribe(
                        observer::onNext,
                        error -> observer.onError(Status.INTERNAL
                                .withDescription("Could not list customers")
                                .asRuntimeException()),
                        observer::onCompleted
                );
    }
}