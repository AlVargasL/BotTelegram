const express = require('express');
const app = express();

app.use(express.json());

// Railway asigna process.env.PORT automáticamente; en local usa el 3001
const PORT = process.env.PORT || 3001;

// Endpoint principal que consulta Spring Boot
app.post('/descuento', (req, res) => {
  const { precio, categoria } = req.body;

  if (precio === undefined || typeof precio !== 'number') {
    return res.status(400).json({ error: 'El campo precio es obligatorio y debe ser numérico' });
  }

  const cat = (categoria || '').toLowerCase();
  let porcentajeDescuento = 5; // Descuento general por defecto (5%)

  if (cat.includes('electronica') || cat.includes('electrónica')) {
    porcentajeDescuento = 15;
  } else if (cat.includes('ropa')) {
    porcentajeDescuento = 20;
  } else if (cat.includes('videojuegos')) {
    porcentajeDescuento = 10;
  }

  const precioFinal = Number((precio * (1 - porcentajeDescuento / 100)).toFixed(2));

  res.json({
    precioOriginal: precio,
    categoria: categoria || 'General',
    porcentajeDescuento,
    precioFinal
  });
});

// Endpoint de salud para verificar que está vivo
app.get('/health', (req, res) => {
  res.json({ status: 'OK', servicio: 'Descuentos Node' });
});

app.listen(PORT, () => {
  console.log(`Servicio auxiliar de descuentos corriendo en puerto ${PORT}`);
});