@Provider
public class GlobalExceptionHandler implements ExceptionMapper<Exception> {
    @Override
    public Response toResponse(Exception e) {
        return Response.status(Response.Status.BAD_REQUEST)
                       .entity(Map.of("error", e.getMessage()))
                       .build();
    }
}
//Tratamento de erros