@Path("/auth")
public class AuthResource {

    @POST
    @Path("/register")
    public Response register(UsuarioDTO dto) { ... }

    @POST
    @Path("/login")
    public Response login(LoginDTO dto) { ... }

    @GET
    @Path("/me")
    @RolesAllowed({"ALUNO","PROFESSOR","ADMIN"})
    public Usuario me(@Context SecurityIdentity identity) { ... }
}

//Recursos REST (Endpoints)