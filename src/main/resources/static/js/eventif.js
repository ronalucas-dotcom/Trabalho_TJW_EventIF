document.documentElement.classList.add('js-enabled');

const menu = document.querySelector('[data-menu]');
if (menu) {
  const links = document.getElementById(menu.getAttribute('aria-controls'));
  menu.addEventListener('click', () => {
    const aberto = links.classList.toggle('is-open');
    menu.setAttribute('aria-expanded', String(aberto));
  });
}

document.addEventListener('submit', (event) => {
  const confirmacao = event.target.dataset.confirm;
  if (confirmacao && !window.confirm(confirmacao)) {
    event.preventDefault();
  }
});

document.querySelector('[data-print]')?.addEventListener('click', () => window.print());
