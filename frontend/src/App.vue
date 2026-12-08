<template>
  <div>
    <nav class="navbar">
      <h2>BusinessPulse</h2>
      <router-link to="/employees">Employees</router-link>
    </nav>

    <RouterView />
  </div>
</template>

<style>
* {
  box-sizing: border-box;
}

body {
  margin: 0;
  background: #f8fafc;
  color: #1e293b;
}

.navbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 30px;
  background: #0f172a;
  color: white;
}

.navbar a {
  color: white;
  text-decoration: none;
}
</style>
