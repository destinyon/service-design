const fs = require('fs');
const path = require('path');

const ADMIN_CATALOG_URL = 'https://unpkg.com/china-division@2.7.0/dist/pca-code.json';

const suffixes = [
    '\u7EF4\u543E\u5C14\u81EA\u6CBB\u533A',
    '\u58EE\u65CF\u81EA\u6CBB\u533A',
    '\u56DE\u65CF\u81EA\u6CBB\u533A',
    '\u7279\u522B\u884C\u653F\u533A',
    '\u54C8\u8428\u514B\u81EA\u6CBB\u5DDE',
    '\u8499\u53E4\u81EA\u6CBB\u5DDE',
    '\u85CF\u65CF\u81EA\u6CBB\u5DDE',
    '\u571F\u5BB6\u65CF\u82D7\u65CF\u81EA\u6CBB\u5DDE',
    '\u82D7\u65CF\u4F97\u65CF\u81EA\u6CBB\u5DDE',
    '\u5E03\u4F9D\u65CF\u82D7\u65CF\u81EA\u6CBB\u5DDE',
    '\u50A3\u65CF\u666F\u9887\u65CF\u81EA\u6CBB\u5DDE',
    '\u5088\u50F3\u65CF\u81EA\u6CBB\u5DDE',
    '\u767D\u65CF\u81EA\u6CBB\u5DDE',
    '\u5F5D\u65CF\u81EA\u6CBB\u5DDE',
    '\u671D\u9C9C\u65CF\u81EA\u6CBB\u5DDE',
    '\u81EA\u6CBB\u5DDE',
    '\u81EA\u6CBB\u53BF',
    '\u81EA\u6CBB\u533A',
    '\u6797\u533A',
    '\u65B0\u533A',
    '\u5730\u533A',
    '\u5E02\u8F96\u533A',
    '\u53BF\u7EA7\u884C\u653F\u533A\u5212',
    '\u7701\u76F4\u8F96',
    '\u5E02',
    '\u7701',
    '\u53BF',
    '\u533A',
    '\u76DF',
    '\u65D7'
];

function fetchJson(url) {
    return new Promise((resolve, reject) => {
        const httpLib = url.startsWith('https') ? require('https') : require('http');
        httpLib.get(url, (res) => {
            if (res.statusCode < 200 || res.statusCode >= 300) {
                reject(new Error(`GET ${url} failed with ${res.statusCode}`));
                res.resume();
                return;
            }
            res.setEncoding('utf8');
            let data = '';
            res.on('data', (chunk) => data += chunk);
            res.on('end', () => {
                try {
                    resolve(JSON.parse(data));
                } catch (error) {
                    reject(error);
                }
            });
        }).on('error', reject);
    });
}

function normalizeName(value) {
    if (!value) return '';
    let text = String(value)
        .replace(/\uFF08.*?\uFF09|\(.*?\)/g, '')
        .replace(/\s+/g, '')
        .trim();
    let changed = true;
    while (changed) {
        changed = false;
        for (const suffix of suffixes) {
            if (text.length > suffix.length && text.endsWith(suffix)) {
                text = text.slice(0, -suffix.length);
                changed = true;
                break;
            }
        }
    }
    return text;
}

function fullCode(code) {
    const text = String(code);
    if (text.length === 2) return `${text}0000`;
    if (text.length === 4) return `${text}00`;
    return text;
}

function escapeSql(value) {
    if (value == null || value === '') return 'NULL';
    return `'${String(value).replace(/'/g, "''")}'`;
}

function add(mapping, name, code) {
    if (!name || !code) return;
    const adcode = fullCode(code);
    const keys = [name, normalizeName(name)];
    for (const key of keys) {
        if (key && !mapping.byName.has(key)) mapping.byName.set(key, adcode);
        if (key) mapping.entries.push([key, adcode]);
    }
}

function buildProvinceCatalog(adminCatalog) {
    const catalog = new Map();
    for (const province of adminCatalog) {
        const mapping = { byName: new Map(), entries: [] };
        add(mapping, province.name, province.code);
        for (const city of province.children || []) {
            add(mapping, city.name, city.code);
            for (const area of city.children || []) {
                add(mapping, area.name, area.code);
            }
        }
        catalog.set(province.name, mapping);
        catalog.set(normalizeName(province.name), mapping);
    }
    addSpecialRegions(catalog);
    return catalog;
}

function addSpecialRegions(catalog) {
    addManualProvince(catalog, '\u9999\u6E2F\u7279\u522B\u884C\u653F\u533A', '810000', [
        ['\u9999\u6E2F', '810000'],
        ['\u9999\u6E2F\u5929\u6587\u53F0', '810000']
    ]);
    addManualProvince(catalog, '\u6FB3\u95E8\u7279\u522B\u884C\u653F\u533A', '820000', [
        ['\u6FB3\u95E8', '820000'],
        ['\u5927\u6F6D\u5C71', '820000']
    ]);
    addManualProvince(catalog, '\u53F0\u6E7E\u7701', '710000', [
        ['\u53F0\u5317', '710100'],
        ['\u53F0\u5317\u5E02', '710100'],
        ['\u9AD8\u96C4', '710200'],
        ['\u9AD8\u96C4\u5E02', '710200'],
        ['\u53F0\u4E2D', '710400'],
        ['\u53F0\u4E2D\u5E02', '710400']
    ]);
}

function addManualProvince(catalog, name, code, children) {
    const mapping = { byName: new Map(), entries: [] };
    add(mapping, name, code);
    for (const [childName, childCode] of children) {
        add(mapping, childName, childCode);
    }
    catalog.set(name, mapping);
    catalog.set(normalizeName(name), mapping);
}

function resolveAdcode(catalog, provinceName, cityName) {
    const mapping = catalog.get(provinceName) || catalog.get(normalizeName(provinceName));
    if (!mapping) return null;
    const key = normalizeName(cityName);
    const direct = mapping.byName.get(cityName) || mapping.byName.get(key);
    if (direct) return direct;
    if (key.length < 2) return null;
    const prefixHit = mapping.entries.find(([entry]) => entry.length > key.length && entry.startsWith(key));
    return prefixHit ? prefixHit[1] : null;
}

async function main() {
    console.log('Fetching administrative adcode catalog...');
    const adminCatalog = await fetchJson(ADMIN_CATALOG_URL);
    const provinceCatalog = buildProvinceCatalog(adminCatalog);

    console.log('Fetching provinces...');
    const provinces = await fetchJson('http://www.nmc.cn/f/rest/province');
    let sql = '\n-- Auto-generated NMC Reference Data\n';

    for (const prov of provinces) {
        sql += `INSERT IGNORE INTO provinces (code, name, url) VALUES (${escapeSql(prov.code)}, ${escapeSql(prov.name)}, ${escapeSql(prov.url)});\n`;

        console.log(`Fetching cities for ${prov.name}...`);
        const cities = await fetchJson(`http://www.nmc.cn/f/rest/province/${prov.code}`);
        for (const city of cities) {
            const cityName = city.city || city.name;
            const adcode = resolveAdcode(provinceCatalog, prov.name, cityName);
            sql += `INSERT IGNORE INTO cities (code, province_code, province_name, city_name, adcode, url) VALUES (${escapeSql(city.code)}, ${escapeSql(prov.code)}, ${escapeSql(prov.name)}, ${escapeSql(cityName)}, ${escapeSql(adcode)}, ${escapeSql(city.url)});\n`;
        }
        await new Promise(r => setTimeout(r, 200));
    }

    const sqlPath = path.join(__dirname, 'sql', 'init.sql');
    fs.appendFileSync(sqlPath, sql, 'utf8');
    console.log('Finished writing to init.sql');
}

main().catch((error) => {
    console.error(error);
    process.exit(1);
});
