const express = require('express');
const cors = require('cors');
const sellersRouter = require('./routes/sellers');

const app = express();
const PORT = 4000;

app.use(cors());
app.use(express.json());
app.use('/api/sellers', sellersRouter);

app.listen(PORT, () => {
  console.log(`Seller Onboard backend running on http://localhost:${PORT}`);
});
