const express = require('express');
const fs = require('fs');
const path = require('path');

const router = express.Router();
const DATA_FILE = path.join(__dirname, '../data/sellers.json');

function readSellers() {
  if (!fs.existsSync(DATA_FILE)) return [];
  return JSON.parse(fs.readFileSync(DATA_FILE, 'utf-8'));
}

function writeSellers(sellers) {
  fs.writeFileSync(DATA_FILE, JSON.stringify(sellers, null, 2));
}

// GET all sellers
router.get('/', (req, res) => {
  res.json(readSellers());
});

// POST new seller (submitted by agent)
router.post('/', (req, res) => {
  const { firstName, lastName, email, phone, businessName } = req.body;
  if (!firstName || !lastName || !email || !phone || !businessName) {
    return res.status(400).json({ error: 'All fields are required' });
  }
  const seller = {
    id: crypto.randomUUID(),
    firstName,
    lastName,
    email,
    phone,
    businessName,
    status: 'pending',
    createdAt: new Date().toISOString(),
  };
  const sellers = readSellers();
  sellers.push(seller);
  writeSellers(sellers);
  res.status(201).json(seller);
});

// PATCH single seller status
router.patch('/:id/status', (req, res) => {
  const { status } = req.body;
  if (!['approved', 'rejected'].includes(status)) {
    return res.status(400).json({ error: 'Status must be approved or rejected' });
  }
  const sellers = readSellers();
  const idx = sellers.findIndex((s) => s.id === req.params.id);
  if (idx === -1) return res.status(404).json({ error: 'Seller not found' });
  sellers[idx].status = status;
  sellers[idx].updatedAt = new Date().toISOString();
  writeSellers(sellers);
  res.json(sellers[idx]);
});

// PATCH bulk status
router.patch('/bulk', (req, res) => {
  const { ids, status } = req.body;
  if (!Array.isArray(ids) || !ids.length) {
    return res.status(400).json({ error: 'ids must be a non-empty array' });
  }
  if (!['approved', 'rejected'].includes(status)) {
    return res.status(400).json({ error: 'Status must be approved or rejected' });
  }
  const sellers = readSellers();
  const updatedAt = new Date().toISOString();
  ids.forEach((id) => {
    const idx = sellers.findIndex((s) => s.id === id);
    if (idx !== -1) {
      sellers[idx].status = status;
      sellers[idx].updatedAt = updatedAt;
    }
  });
  writeSellers(sellers);
  res.json({ updated: ids.length });
});

module.exports = router;
