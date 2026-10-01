@Document(collection = "cursos")
public class Curso {
    private String id;
    private String titulo;
    private String descricao;
    private String autorId;
    private List<String> aulas;
    private String categoria;
    private Double avaliacaoMedia;
}
public interface CursoRepository extends MongoRepository<Curso, String> {}

@RestController
@RequestMapping("/cursos")
public class CursoController {
    @Autowired
    private CursoRepository repository;

    @GetMapping
    public List<Curso> listar() {
        return repository.findAll();
    }

    @PostMapping
    public Curso salvar(@RequestBody Curso curso) {
        return repository.save(curso);
    }
}

@Bean
public WebMvcConfigurer corsConfigurer() {
    return new WebMvcConfigurer() {
        @Override
        public void addCorsMappings(CorsRegistry registry) {
            registry.addMapping("/**").allowedOrigins("http://localhost:4200");
        }
    };
}