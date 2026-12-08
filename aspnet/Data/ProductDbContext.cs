using AspNetBackend.Models;
using Microsoft.EntityFrameworkCore;

namespace AspNetBackend.Data;

public sealed class ProductDbContext(DbContextOptions<ProductDbContext> options)
    : DbContext(options)
{
    public DbSet<Category> Categories => Set<Category>();

    public DbSet<Product> Products => Set<Product>();

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        modelBuilder.HasDefaultSchema("aspnet");

        modelBuilder.Entity<Category>(entity =>
        {
            entity.ToTable("categories");
            entity.HasKey(category => category.Id);
            entity.Property(category => category.Id).HasColumnName("id");
            entity.Property(category => category.Name)
                .HasColumnName("name")
                .HasMaxLength(100)
                .IsRequired();
            entity.HasIndex(category => category.Name).IsUnique();
        });

        modelBuilder.Entity<Product>(entity =>
        {
            entity.ToTable("products");
            entity.HasKey(product => product.Id);
            entity.Property(product => product.Id).HasColumnName("id");
            entity.Property(product => product.Title)
                .HasColumnName("title")
                .HasMaxLength(255)
                .IsRequired();
            entity.Property(product => product.Price)
                .HasColumnName("price")
                .HasPrecision(12, 2);
            entity.Property(product => product.Description)
                .HasColumnName("description");
            entity.Property(product => product.CategoryId)
                .HasColumnName("category_id");
            entity.Property(product => product.Image)
                .HasColumnName("image")
                .HasMaxLength(255);
            entity.Property(product => product.RatingRate)
                .HasColumnName("rating_rate")
                .HasPrecision(3, 2);
            entity.Property(product => product.RatingCount)
                .HasColumnName("rating_count");
            entity.HasOne(product => product.Category)
                .WithMany(category => category.Products)
                .HasForeignKey(product => product.CategoryId)
                .OnDelete(DeleteBehavior.Restrict);
        });
    }
}
