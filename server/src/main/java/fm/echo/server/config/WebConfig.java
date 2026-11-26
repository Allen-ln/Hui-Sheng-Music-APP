package fm.echo.server.config;

import fm.echo.server.security.AppAuthInterceptor;
import fm.echo.server.security.AuthInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;
    private final AppAuthInterceptor appAuthInterceptor;
    private final String uploadDir;

    public WebConfig(AuthInterceptor authInterceptor,
                     AppAuthInterceptor appAuthInterceptor,
                     @Value("${app.upload.dir:./uploads}") String uploadDir) {
        this.authInterceptor = authInterceptor;
        this.appAuthInterceptor = appAuthInterceptor;
        this.uploadDir = uploadDir;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 管理端：除登录外全部需要 token
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/login", "/api/app/**");
        // App 端：只有 /api/app/secure/** 需要登录，其余只读接口保持免登录
        registry.addInterceptor(appAuthInterceptor)
                .addPathPatterns("/api/app/secure/**");
    }

    /** 上传的图片直接由容器托管，不经过 @RestController，减少一次拷贝 */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
        String location = root.toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(location)
                .setCachePeriod(3600);
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .maxAge(3600);
    }
}
