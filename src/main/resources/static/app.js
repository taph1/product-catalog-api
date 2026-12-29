const API = '/api/v1'
const PAGE_SIZE = 9
const $ = selector => document.querySelector(selector)

const filters = $('#filters')
const loginForm = $('#login-form')
const productForm = $('#product-form')

let page = 0
let editingId = null
let lastRequest = 0
let session = JSON.parse(sessionStorage.getItem('session') || 'null')

// ---------- Talking to the API ----------

const ERRORS = {
    INVALID_CREDENTIALS: 'El usuario o la contraseña no son correctos.',
    UNAUTHORIZED: 'Tu sesión ha terminado. Vuelve a entrar.',
    FORBIDDEN: 'Tu cuenta no puede hacer cambios.',
    RESOURCE_NOT_FOUND: 'Ese producto ya no existe.',
    VALIDATION_ERROR: 'Revisa los datos del formulario.'
}

async function api(path, method = 'GET', body) {
    const headers = {}
    if (body) headers['Content-Type'] = 'application/json'
    if (session) headers.Authorization = `Bearer ${session.token}`

    let response
    try {
        response = await fetch(API + path, { method, headers, body: body && JSON.stringify(body) })
    } catch {
        throw new Error('No se ha podido conectar con el servidor.')
    }
    const result = await response.json().catch(() => ({}))
    if (!response.ok) {
        if (result.code === 'UNAUTHORIZED') setSession(null)
        throw new Error(ERRORS[result.code] || 'Algo ha fallado. Inténtalo de nuevo.')
    }
    return result.data
}

// ---------- Session ----------

const isAdmin = () => session?.role === 'ADMIN'

function setSession(value) {
    session = value
    if (value) sessionStorage.setItem('session', JSON.stringify(value))
    else sessionStorage.removeItem('session')

    $('#user').textContent = value ? value.username : ''
    $('#user').hidden = $('#logout').hidden = !value
    $('#login-open').hidden = !!value
    $('#new').hidden = !isAdmin()
}

// ---------- Catalog ----------

const euros = new Intl.NumberFormat('es-ES', { style: 'currency', currency: 'EUR' })

// Always writes with textContent, so product data can never run as HTML
function element(tag, className, text) {
    const node = document.createElement(tag)
    if (className) node.className = className
    if (text !== undefined) node.textContent = text
    return node
}

function button(text, label, onClick) {
    const node = element('button', 'plain', text)
    node.type = 'button'
    node.setAttribute('aria-label', label)
    node.addEventListener('click', onClick)
    return node
}

function card(product) {
    const item = element('li', 'card')
    const bottom = element('div', 'bottom')
    const inStock = product.stockQuantity > 0
    bottom.append(
        element('span', 'price', euros.format(product.price)),
        element('span', inStock ? 'stock' : 'stock none', inStock ? `${product.stockQuantity} en stock` : 'Agotado')
    )
    item.append(
        element('p', 'category', product.categoryName),
        element('h2', '', product.name),
        element('p', '', product.description),
        bottom
    )
    if (isAdmin()) {
        const actions = element('div', 'actions')
        actions.append(
            button('Editar', `Editar ${product.name}`, () => openProduct(product)),
            button('Eliminar', `Eliminar ${product.name}`, () => removeProduct(product))
        )
        item.append(actions)
    }
    return item
}

function showMessage(text = '') {
    $('#message').textContent = text
    $('#message').hidden = !text
}

async function loadProducts() {
    const params = new URLSearchParams()
    for (const [name, value] of new FormData(filters)) {
        if (value.trim() && name !== 'sort') params.set(name, value.trim())
    }
    const [sortBy, direction] = filters.elements.sort.value.split(',')
    params.set('sortBy', sortBy)
    params.set('direction', direction)
    params.set('page', page)
    params.set('size', PAGE_SIZE)

    // While typing, an older answer can arrive after a newer one: ignore it
    const request = ++lastRequest
    try {
        const result = await api(`/products?${params}`)
        if (request !== lastRequest) return
        if (page > 0 && page >= result.totalPages) {
            page = Math.max(0, result.totalPages - 1)
            return loadProducts()
        }
        showMessage()
        $('#products').replaceChildren(...result.content.map(card))
        $('#count').textContent = result.totalElements === 0
            ? 'No hay productos con estos filtros.'
            : `${result.totalElements} ${result.totalElements === 1 ? 'producto' : 'productos'}`
        $('#page').textContent = `Página ${page + 1} de ${Math.max(1, result.totalPages)}`
        $('#prev').disabled = page === 0
        $('#next').disabled = page + 1 >= result.totalPages
    } catch (error) {
        if (request === lastRequest) showMessage(error.message)
    }
}

async function loadCategories() {
    const categories = await api('/categories')
    const options = () => categories.map(({ id, name }) => new Option(name, id))
    filters.elements.categoryId.append(...options())
    productForm.elements.categoryId.append(...options())
}

// ---------- Forms ----------

// Runs a form's action, blocks double clicks and shows any error inside the form
function onSubmit(form, action) {
    form.addEventListener('submit', async event => {
        event.preventDefault()
        const submit = form.querySelector('[type=submit]')
        const error = form.querySelector('.form-error')
        submit.disabled = true
        error.textContent = ''
        try {
            await action(Object.fromEntries(new FormData(form)))
            form.closest('dialog').close()
            await loadProducts()
        } catch (problem) {
            error.textContent = problem.message
        } finally {
            submit.disabled = false
        }
    })
}

function openDialog(form) {
    form.querySelector('.form-error').textContent = ''
    form.closest('dialog').showModal()
}

function openProduct(product) {
    editingId = product?.id ?? null
    productForm.reset()
    $('#product-title').textContent = product ? 'Editar producto' : 'Añadir producto'
    if (product) {
        for (const name of ['name', 'description', 'price', 'stockQuantity', 'categoryId']) {
            productForm.elements[name].value = product[name]
        }
    }
    openDialog(productForm)
}

async function removeProduct(product) {
    if (!confirm(`¿Eliminar "${product.name}"?`)) return
    try {
        await api(`/products/${product.id}`, 'DELETE')
        await loadProducts()
    } catch (error) {
        await loadProducts()
        showMessage(error.message)
    }
}

onSubmit(loginForm, async data => {
    setSession(await api('/auth/login', 'POST', data))
    loginForm.reset()
})

onSubmit(productForm, data => {
    const body = { ...data, stockQuantity: Number(data.stockQuantity), categoryId: Number(data.categoryId) }
    return editingId === null
        ? api('/products', 'POST', body)
        : api(`/products/${editingId}`, 'PUT', body)
})

// ---------- Events ----------

let typing
filters.addEventListener('input', () => {
    clearTimeout(typing)
    typing = setTimeout(() => { page = 0; loadProducts() }, 250)
})
filters.addEventListener('submit', event => event.preventDefault())
$('#prev').addEventListener('click', () => { page--; loadProducts() })
$('#next').addEventListener('click', () => { page++; loadProducts() })
$('#new').addEventListener('click', () => openProduct())
$('#login-open').addEventListener('click', () => openDialog(loginForm))
$('#logout').addEventListener('click', () => { setSession(null); loadProducts() })
document.querySelectorAll('[data-close]').forEach(node =>
    node.addEventListener('click', () => node.closest('dialog').close()))

setSession(session)
loadProducts()
loadCategories().catch(error => showMessage(error.message))
