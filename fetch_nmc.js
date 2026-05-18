const https = require('http'); // nmc uses http or https? Let's check nmc.cn
const fs = require('fs');
const path = require('path');

const fetchJson = (url) => {
    return new Promise((resolve, reject) => {
        const httpLib = url.startsWith('https') ? require('https') : require('http');
        httpLib.get(url, (res) => {
            res.setEncoding('utf8');
            let data = '';
            res.on('data', (chunk) => data += chunk);
            res.on('end', () => {
                try {
                    resolve(JSON.parse(data));
                } catch (e) {
                    reject(e);
                }
            });
        }).on('error', reject);
    });
};

const main = async () => {
    try {
        console.log('Fetching provinces...');
        const provinces = await fetchJson('http://www.nmc.cn/f/rest/province');
        let sql = '\n-- Auto-generated NMC Reference Data\n';
        
        for (const prov of provinces) {
            sql += `INSERT IGNORE INTO provinces (code, name, url) VALUES ('${prov.code}', '${prov.name}', '${prov.url}');\n`;
            
            console.log(`Fetching cities for ${prov.name}...`);
            const cities = await fetchJson(`http://www.nmc.cn/f/rest/province/${prov.code}`);
            for (const city of cities) {
                // Some fields might need escaping
                const cityName = city.city || city.name; // Not sure on exact JSON structure, need to check
                sql += `INSERT IGNORE INTO cities (code, province_code, province_name, city_name, url) VALUES ('${city.code}', '${prov.code}', '${prov.name}', '${city.city}', '${city.url}');\n`;
            }
            // Add a delay to avoid rate limiting
            await new Promise(r => setTimeout(r, 200));
        }
        
        const sqlPath = path.join(__dirname, 'sql', 'init.sql');
        fs.appendFileSync(sqlPath, sql);
        console.log('Finished writing to init.sql');
    } catch (e) {
        console.error(e);
    }
};

main();
